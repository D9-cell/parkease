import { FormEvent, useEffect, useMemo, useState, useTransition } from 'react';
import { serviceFetch } from '@parkease/api-client';
import type {
  Amenity,
  AuthSession,
  BookingView,
  BootstrapSnapshot,
  ChatReply,
  HostMetrics,
  SearchResult,
  SpotAvailability,
  SpotDetails,
  VehicleType,
} from '@parkease/api-client';

type SearchFormState = {
  cityId: string;
  subAreaId: string;
  query: string;
  vehicleType: VehicleType;
  startLocal: string;
  endLocal: string;
  maxPrice: string;
  amenities: Amenity[];
};

type ChatMessage = {
  id: string;
  role: 'user' | 'assistant';
  text: string;
  quickReplies?: string[];
  results?: SearchResult[];
  booking?: BookingView | null;
};

const amenityChoices: Amenity[] = ['COVERED', 'CCTV', 'EV_CHARGING', 'SECURITY_GUARD', 'GATED', 'FAST_EXIT'];
const vehicleChoices: VehicleType[] = ['FOUR_WHEELER', 'SUV', 'TWO_WHEELER', 'COMMERCIAL'];

function App() {
  const [bootstrap, setBootstrap] = useState<BootstrapSnapshot | null>(null);
  const [session, setSession] = useState<AuthSession | null>(null);
  const [searchForm, setSearchForm] = useState<SearchFormState>(() => ({
    cityId: '',
    subAreaId: '',
    query: '',
    vehicleType: 'FOUR_WHEELER',
    startLocal: defaultStartLocal(),
    endLocal: defaultEndLocal(),
    maxPrice: '',
    amenities: ['COVERED', 'CCTV'],
  }));
  const [searchResults, setSearchResults] = useState<SearchResult[]>([]);
  const [selectedSpotId, setSelectedSpotId] = useState<string>('');
  const [selectedSpot, setSelectedSpot] = useState<SpotDetails | null>(null);
  const [selectedAvailability, setSelectedAvailability] = useState<SpotAvailability | null>(null);
  const [myBookings, setMyBookings] = useState<BookingView[]>([]);
  const [hostMetrics, setHostMetrics] = useState<HostMetrics | null>(null);
  const [selectedVehicleId, setSelectedVehicleId] = useState<string>('');
  const [chatInput, setChatInput] = useState('Find covered parking near my city center for tomorrow morning under Rs 70 per hour');
  const [chatSessionId, setChatSessionId] = useState('');
  const [chatMessages, setChatMessages] = useState<ChatMessage[]>([]);
  const [errorMessage, setErrorMessage] = useState<string>('');
  const [isBusy, startTransition] = useTransition();
  const [isChatBusy, setIsChatBusy] = useState(false);

  const activeCitySubAreas = useMemo(
    () => bootstrap?.subAreas.filter((subArea) => subArea.cityId === searchForm.cityId) ?? [],
    [bootstrap, searchForm.cityId],
  );

  const selectedVehicle = useMemo(
    () => session?.vehicles.find((vehicle) => vehicle.id === selectedVehicleId) ?? session?.vehicles[0] ?? null,
    [selectedVehicleId, session],
  );

  const canBookSelectedSpot = Boolean(session && selectedVehicle && selectedAvailability?.available);

  useEffect(() => {
    void loadBootstrap();
  }, []);

  useEffect(() => {
    if (!bootstrap) {
      return;
    }
    if (!searchForm.cityId) {
      setSearchForm((current) => ({
        ...current,
        cityId: bootstrap.cities[0]?.id ?? '',
      }));
    }

    const savedUserId = window.localStorage.getItem('parkease-demo-user-id');
    const savedUser = bootstrap.demoUsers.find((user) => user.id === savedUserId);
    const fallbackUserId = bootstrap.demoUsers.find((user) => user.roles.includes('DRIVER'))?.id ?? bootstrap.demoUsers[0]?.id;
    const userId = savedUser?.roles.includes('DRIVER') ? savedUser.id : fallbackUserId;
    if (userId && (!session || session.user.id !== userId)) {
      void login(userId);
    }
  }, [bootstrap]);

  useEffect(() => {
    if (!session) {
      return;
    }
    setSelectedVehicleId(session.vehicles[0]?.id ?? '');
    void refreshUserData(session);
  }, [session?.token]);

  useEffect(() => {
    if (!selectedSpotId) {
      setSelectedSpot(null);
      setSelectedAvailability(null);
      return;
    }
    void loadSelectedSpot(selectedSpotId);
  }, [selectedSpotId, searchForm.startLocal, searchForm.endLocal]);

  async function loadBootstrap() {
    try {
      const data = await serviceFetch<BootstrapSnapshot>('search', '/api/v1/bootstrap');
      const preferredSpotId = await resolvePreferredSpotId(data.featuredSpots, searchForm.startLocal, searchForm.endLocal);
      setBootstrap(data);
      startTransition(() => {
        setSearchResults(data.featuredSpots);
        setSelectedSpotId(preferredSpotId);
      });
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function login(userId: string) {
    try {
      setErrorMessage('');
      const nextSession = await serviceFetch<AuthSession>('identity', '/api/v1/auth/demo-login', {
        method: 'POST',
        body: JSON.stringify({ userId }),
      });
      setSession(nextSession);
      window.localStorage.setItem('parkease-demo-user-id', userId);
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function refreshUserData(activeSession: AuthSession) {
    try {
      const [bookings, host] = await Promise.all([
        serviceFetch<BookingView[]>('booking', '/api/v1/bookings/me', {}, activeSession.token),
        activeSession.user.roles.includes('HOST') ? serviceFetch<HostMetrics>('analytics', '/api/v1/dashboard/host', {}, activeSession.token) : Promise.resolve(null),
      ]);
      setMyBookings(bookings);
      setHostMetrics(host);
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function loadSelectedSpot(spotId: string) {
    try {
      const [details, availability] = await Promise.all([
        serviceFetch<SpotDetails>('listing', `/api/v1/spots/${spotId}`),
        serviceFetch<SpotAvailability>('booking', `/api/v1/bookings/spots/${spotId}/availability?startTime=${encodeURIComponent(toIso(searchForm.startLocal))}&endTime=${encodeURIComponent(toIso(searchForm.endLocal))}`),
      ]);
      setSelectedSpot(details);
      setSelectedAvailability(availability);
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      setErrorMessage('');
      const query = new URLSearchParams();
      if (searchForm.cityId) {
        query.set('cityId', searchForm.cityId);
      }
      if (searchForm.subAreaId) {
        query.set('subAreaId', searchForm.subAreaId);
      }
      if (searchForm.query) {
        query.set('query', searchForm.query);
      }
      query.set('vehicleType', searchForm.vehicleType);
      query.set('startTime', toIso(searchForm.startLocal));
      query.set('endTime', toIso(searchForm.endLocal));
      if (searchForm.maxPrice) {
        query.set('maxPricePerHour', searchForm.maxPrice);
      }
      if (searchForm.amenities.length) {
        query.set('amenities', searchForm.amenities.join(','));
      }
      query.set('limit', '24');

      const results = await serviceFetch<SearchResult[]>('search', `/api/v1/spots/search?${query.toString()}`);
      const preferredSpotId = await resolvePreferredSpotId(results, searchForm.startLocal, searchForm.endLocal);
      startTransition(() => {
        setSearchResults(results);
        setSelectedSpotId(preferredSpotId);
      });
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function handleBookSpot(spotId: string) {
    if (!session || !selectedVehicle) {
      setErrorMessage('Pick a demo user with a vehicle before booking.');
      return;
    }
    try {
      setErrorMessage('');
      await serviceFetch<BookingView>(
        'booking',
        '/api/v1/bookings',
        {
          method: 'POST',
          body: JSON.stringify({
            spotId,
            vehicleId: selectedVehicle.id,
            startTime: toIso(searchForm.startLocal),
            endTime: toIso(searchForm.endLocal),
            idempotencyKey: globalThis.crypto?.randomUUID?.() ?? `${Date.now()}`,
            note: 'Booked from ParkEase web experience',
          }),
        },
        session.token,
      );
      await refreshUserData(session);
      await loadSelectedSpot(spotId);
    } catch (error) {
      const message = asErrorMessage(error);
      if (message.includes('no longer available')) {
        const fallbackSpotId = await resolvePreferredSpotId(
          searchResults.filter((result) => result.spotId !== spotId),
          searchForm.startLocal,
          searchForm.endLocal,
        );
        if (fallbackSpotId) {
          setSelectedSpotId(fallbackSpotId);
        } else {
          await loadSelectedSpot(spotId);
        }
      }
      setErrorMessage(message);
    }
  }

  async function resolvePreferredSpotId(results: SearchResult[], startLocal: string, endLocal: string) {
    const requestedStart = encodeURIComponent(toIso(startLocal));
    const requestedEnd = encodeURIComponent(toIso(endLocal));

    for (const result of results) {
      try {
        const availability = await serviceFetch<SpotAvailability>(
          'booking',
          `/api/v1/bookings/spots/${result.spotId}/availability?startTime=${requestedStart}&endTime=${requestedEnd}`,
        );
        if (availability.available) {
          return result.spotId;
        }
      } catch {
        return result.spotId;
      }
    }

    return results[0]?.spotId ?? '';
  }

  async function mutateBooking(bookingId: string, action: 'cancel' | 'checkin' | 'checkout') {
    if (!session) {
      return;
    }
    try {
      setErrorMessage('');
      await serviceFetch<BookingView>('booking', `/api/v1/bookings/${bookingId}/${action}`, { method: 'POST' }, session.token);
      await refreshUserData(session);
      if (selectedSpotId) {
        await loadSelectedSpot(selectedSpotId);
      }
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function sendChat(message: string) {
    if (!session || !message.trim()) {
      return;
    }
    const userMessage: ChatMessage = {
      id: `user-${Date.now()}`,
      role: 'user',
      text: message,
    };
    setChatMessages((current) => [...current, userMessage]);
    setChatInput('');
    setIsChatBusy(true);
    try {
      const response = await serviceFetch<ChatReply>(
        'ai',
        '/api/v1/chat',
        {
          method: 'POST',
          body: JSON.stringify({ sessionId: chatSessionId, message }),
        },
        session.token,
      );
      setChatSessionId(response.sessionId);
      const assistantMessage: ChatMessage = {
        id: `assistant-${Date.now()}`,
        role: 'assistant',
        text: response.reply,
        quickReplies: response.quickReplies,
        results: response.suggestedSpots,
        booking: response.booking,
      };
      setChatMessages((current) => [...current, assistantMessage]);
      if (response.suggestedSpots.length) {
        startTransition(() => {
          setSearchResults(response.suggestedSpots);
          setSelectedSpotId(response.suggestedSpots[0]?.spotId ?? '');
        });
      }
      if (response.booking) {
        await refreshUserData(session);
      }
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    } finally {
      setIsChatBusy(false);
    }
  }

  function toggleAmenity(amenity: Amenity) {
    setSearchForm((current) => ({
      ...current,
      amenities: current.amenities.includes(amenity)
        ? current.amenities.filter((value) => value !== amenity)
        : [...current.amenities, amenity],
    }));
  }

  return (
    <div className="app-shell">
      <div className="ambient ambient-left" />
      <div className="ambient ambient-right" />
      <header className="hero-card">
        <div>
          <p className="eyebrow">ParkEase India</p>
          <h1>Parking inventory, bookings, host operations, and assistant booking in one root implementation.</h1>
          <p className="hero-copy">
            Seeded for dense Indian metros with live demo users, several hundred parking spots, and enough booking history to exercise both the driver and host flows.
          </p>
        </div>
        <div className="hero-stats">
          <MetricCard label="Cities" value={bootstrap?.seedSummary.cityCount ?? 0} />
          <MetricCard label="Live Spots" value={bootstrap?.seedSummary.spotCount ?? 0} />
          <MetricCard label="Seeded Bookings" value={bootstrap?.seedSummary.bookingCount ?? 0} />
          <MetricCard label="Demo Users" value={bootstrap?.seedSummary.userCount ?? 0} />
        </div>
      </header>

      {errorMessage ? <div className="error-banner">{errorMessage}</div> : null}

      <main className="dashboard-grid">
        <section className="panel stack-gap">
          <div className="panel-head">
            <div>
              <p className="eyebrow">Session</p>
              <h2>Demo identity switcher</h2>
            </div>
            <span className="badge badge-live">Local-first</span>
          </div>

          <label className="field-label">
            Active demo user
            <select
              className="field"
              value={session?.user.id ?? ''}
              onChange={(event) => void login(event.target.value)}
            >
              {(bootstrap?.demoUsers ?? []).map((user) => (
                <option key={user.id} value={user.id}>
                  {user.fullName} · {user.roles.join(', ')}
                </option>
              ))}
            </select>
          </label>

          {session ? (
            <div className="identity-card">
              <div>
                <p className="identity-name">{session.user.fullName}</p>
                <p className="identity-meta">{session.user.phone} · {session.user.roles.join(' / ')}</p>
              </div>
              <div className="identity-stats">
                <span>Wallet Rs {Math.round(session.user.walletBalance)}</span>
                <span>Rating {session.user.rating.toFixed(1)}</span>
              </div>
            </div>
          ) : null}

          <label className="field-label">
            Booking vehicle
            <select
              className="field"
              value={selectedVehicleId}
              onChange={(event) => setSelectedVehicleId(event.target.value)}
            >
              {(session?.vehicles ?? []).map((vehicle) => (
                <option key={vehicle.id} value={vehicle.id}>
                  {vehicle.registrationNumber} · {vehicle.model} · {vehicle.type}
                </option>
              ))}
            </select>
          </label>

          <div className="mini-grid">
            <InfoPill label="Token" value={session?.token.slice(0, 18) ?? 'Not logged in'} />
            <InfoPill label="Vehicles" value={`${session?.vehicles.length ?? 0}`} />
            <InfoPill label="My bookings" value={`${myBookings.length}`} />
            <InfoPill label="Host mode" value={session?.user.roles.includes('HOST') ? 'On' : 'Off'} />
          </div>
        </section>

        <section className="panel panel-wide stack-gap">
          <div className="panel-head">
            <div>
              <p className="eyebrow">Search</p>
              <h2>Discover seeded parking supply</h2>
            </div>
            <span className="badge">{isBusy ? 'Refreshing' : `${searchResults.length} results`}</span>
          </div>

          <form className="search-form" onSubmit={handleSearch}>
            <label className="field-label">
              City
              <select
                className="field"
                value={searchForm.cityId}
                onChange={(event) =>
                  setSearchForm((current) => ({
                    ...current,
                    cityId: event.target.value,
                    subAreaId: '',
                  }))
                }
              >
                {(bootstrap?.cities ?? []).map((city) => (
                  <option key={city.id} value={city.id}>
                    {city.name}
                  </option>
                ))}
              </select>
            </label>

            <label className="field-label">
              Sub-area
              <select
                className="field"
                value={searchForm.subAreaId}
                onChange={(event) => setSearchForm((current) => ({ ...current, subAreaId: event.target.value }))}
              >
                <option value="">Any sub-area</option>
                {activeCitySubAreas.map((subArea) => (
                  <option key={subArea.id} value={subArea.id}>
                    {subArea.name}
                  </option>
                ))}
              </select>
            </label>

            <label className="field-label field-span-2">
              Free-text request
              <input
                className="field"
                value={searchForm.query}
                onChange={(event) => setSearchForm((current) => ({ ...current, query: event.target.value }))}
                placeholder="Covered parking near metro, office bay, EV-ready slot..."
              />
            </label>

            <label className="field-label">
              Vehicle type
              <select
                className="field"
                value={searchForm.vehicleType}
                onChange={(event) => setSearchForm((current) => ({ ...current, vehicleType: event.target.value as VehicleType }))}
              >
                {vehicleChoices.map((vehicleType) => (
                  <option key={vehicleType} value={vehicleType}>
                    {vehicleType.replaceAll('_', ' ')}
                  </option>
                ))}
              </select>
            </label>

            <label className="field-label">
              Max Rs/hour
              <input
                className="field"
                type="number"
                min="0"
                value={searchForm.maxPrice}
                onChange={(event) => setSearchForm((current) => ({ ...current, maxPrice: event.target.value }))}
              />
            </label>

            <label className="field-label">
              Start
              <input
                className="field"
                type="datetime-local"
                value={searchForm.startLocal}
                onChange={(event) => setSearchForm((current) => ({ ...current, startLocal: event.target.value }))}
              />
            </label>

            <label className="field-label">
              End
              <input
                className="field"
                type="datetime-local"
                value={searchForm.endLocal}
                onChange={(event) => setSearchForm((current) => ({ ...current, endLocal: event.target.value }))}
              />
            </label>

            <div className="field-label field-span-2">
              Amenities
              <div className="chip-wrap">
                {amenityChoices.map((amenity) => (
                  <button
                    key={amenity}
                    type="button"
                    className={`chip ${searchForm.amenities.includes(amenity) ? 'chip-active' : ''}`}
                    onClick={() => toggleAmenity(amenity)}
                  >
                    {amenity.replaceAll('_', ' ')}
                  </button>
                ))}
              </div>
            </div>

            <button className="primary-button field-span-2" type="submit">
              Search seeded supply
            </button>
          </form>

          <div className="results-list">
            {searchResults.map((result) => (
              <button
                key={result.spotId}
                className={`result-card ${selectedSpotId === result.spotId ? 'result-card-active' : ''}`}
                onClick={() => setSelectedSpotId(result.spotId)}
              >
                <div className="result-topline">
                  <div>
                    <p className="result-title">{result.title}</p>
                    <p className="result-subtitle">{result.subAreaName}, {result.cityName}</p>
                  </div>
                  <div className="price-tag">Rs {Math.round(result.pricePerHour)}/h</div>
                </div>
                <p className="result-copy">{result.address}</p>
                <div className="result-metrics">
                  <span>{result.distanceKm.toFixed(2)} km</span>
                  <span>{result.rating.toFixed(1)} stars</span>
                  <span>{result.accessType}</span>
                  <span>{result.instantBook ? 'Instant book' : 'Host confirm'}</span>
                </div>
                <div className="chip-wrap compact">
                  {result.amenities.slice(0, 4).map((amenity) => (
                    <span key={amenity} className="chip chip-static">
                      {amenity.replaceAll('_', ' ')}
                    </span>
                  ))}
                </div>
              </button>
            ))}
          </div>
        </section>

        <section className="panel stack-gap">
          <div className="panel-head">
            <div>
              <p className="eyebrow">Spot deck</p>
              <h2>Booking-ready detail</h2>
            </div>
            <span className={`badge ${selectedAvailability?.available ? 'badge-live' : 'badge-muted'}`}>
              {selectedAvailability?.available ? 'Available now' : 'Unavailable'}
            </span>
          </div>

          {selectedSpot ? (
            <>
              <div className="spot-stage">
                <div>
                  <h3>{selectedSpot.spot.title}</h3>
                  <p>{selectedSpot.spot.description}</p>
                </div>
                  <button className="primary-button" disabled={!canBookSelectedSpot} onClick={() => void handleBookSpot(selectedSpot.spot.id)}>
                    {selectedAvailability?.available ? 'Book this spot' : 'Spot unavailable'}
                </button>
              </div>

              <div className="mini-grid">
                <InfoPill label="Host" value={selectedSpot.host.fullName} />
                <InfoPill label="Price" value={`Rs ${Math.round(selectedSpot.spot.pricePerHour)}/h`} />
                <InfoPill label="Reviews" value={`${selectedSpot.spot.reviewCount}`} />
                <InfoPill label="Rating" value={selectedSpot.spot.rating.toFixed(1)} />
              </div>

              <div className="section-block">
                <p className="section-title">Highlights</p>
                <div className="chip-wrap compact">
                  {selectedSpot.highlights.map((highlight) => (
                    <span className="chip chip-static" key={highlight}>{highlight}</span>
                  ))}
                </div>
              </div>

              <div className="section-block">
                <p className="section-title">Weekly windows</p>
                <div className="timeline-stack">
                  {selectedSpot.weeklyWindows.map((window) => (
                    <div key={`${window.dayOfWeek}-${window.openTime}`} className="timeline-row">
                      <span>{window.dayOfWeek}</span>
                      <span>{window.openTime.slice(0, 5)} - {window.closeTime.slice(0, 5)}</span>
                    </div>
                  ))}
                </div>
              </div>

              <div className="section-block">
                <p className="section-title">Upcoming blocked slots</p>
                <div className="timeline-stack">
                  {(selectedAvailability?.blockedSlots ?? []).slice(0, 5).map((slot) => (
                    <div key={`${slot.startTime}-${slot.endTime}`} className="timeline-row">
                      <span>{formatDateTime(slot.startTime)}</span>
                      <span>{slot.status}</span>
                    </div>
                  ))}
                </div>
              </div>
            </>
          ) : (
            <div className="empty-state">Choose a search result to inspect booking windows, host details, and seeded conflicts.</div>
          )}
        </section>
      </main>

      <section className="secondary-grid">
        <section className="panel stack-gap">
          <div className="panel-head">
            <div>
              <p className="eyebrow">Trips</p>
              <h2>Driver booking timeline</h2>
            </div>
            <span className="badge">{myBookings.length} entries</span>
          </div>

          <div className="booking-list">
            {myBookings.map((booking) => (
              <article className="booking-card" key={booking.bookingId}>
                <div className="booking-head">
                  <div>
                    <p className="booking-title">{booking.spotTitle}</p>
                    <p className="booking-meta">{booking.subAreaName}, {booking.cityName}</p>
                  </div>
                  <span className={`badge ${booking.status === 'ACTIVE' ? 'badge-live' : booking.status === 'COMPLETED' ? 'badge-muted' : ''}`}>
                    {booking.status}
                  </span>
                </div>
                <div className="booking-meta-grid">
                  <span>{formatDateTime(booking.startTime)}</span>
                  <span>PIN {booking.pin}</span>
                  <span>Rs {Math.round(booking.lockedPrice)}</span>
                  <span>{booking.vehicleNumber}</span>
                </div>
                <div className="action-row">
                  {booking.cancellable ? <button className="ghost-button" onClick={() => void mutateBooking(booking.bookingId, 'cancel')}>Cancel</button> : null}
                  {booking.canCheckIn ? <button className="ghost-button" onClick={() => void mutateBooking(booking.bookingId, 'checkin')}>Check in</button> : null}
                  {booking.canCheckOut ? <button className="ghost-button" onClick={() => void mutateBooking(booking.bookingId, 'checkout')}>Check out</button> : null}
                </div>
              </article>
            ))}
          </div>
        </section>

        <section className="panel stack-gap">
          <div className="panel-head">
            <div>
              <p className="eyebrow">Host HQ</p>
              <h2>Inventory and payout pulse</h2>
            </div>
            <span className="badge">{hostMetrics ? 'Enabled' : 'Driver-only user'}</span>
          </div>

          {hostMetrics ? (
            <>
              <div className="hero-stats compact-stats">
                <MetricCard label="Active spots" value={hostMetrics.activeSpots} />
                <MetricCard label="Total bookings" value={hostMetrics.totalBookings} />
                <MetricCard label="Monthly revenue" value={`Rs ${Math.round(hostMetrics.monthlyRevenue)}`} />
                <MetricCard label="Utilization" value={`${Number(hostMetrics.utilizationPercent).toFixed(1)}%`} />
              </div>

              <div className="booking-list slim-list">
                {hostMetrics.ownedSpots.slice(0, 6).map((spot) => (
                  <article className="spot-card-mini" key={spot.id}>
                    <div>
                      <p className="booking-title">{spot.title}</p>
                      <p className="booking-meta">{spot.accessType} · Rs {Math.round(spot.pricePerHour)}/h</p>
                    </div>
                    <span>{spot.rating.toFixed(1)} / 5</span>
                  </article>
                ))}
              </div>
            </>
          ) : (
            <div className="empty-state">Switch to a HOST or HOST/DRIVER demo user to see seeded host metrics.</div>
          )}
        </section>
      </section>

      <section className="panel chat-panel stack-gap">
        <div className="panel-head">
          <div>
            <p className="eyebrow">Assistant</p>
            <h2>Conversational booking agent</h2>
          </div>
          <span className="badge">{isChatBusy ? 'Thinking' : 'Ready'}</span>
        </div>

        <div className="chat-thread">
          {chatMessages.length === 0 ? (
            <div className="empty-state">Ask for parking near a metro, tech park, or market, then tell the assistant to book one of the returned results.</div>
          ) : null}
          {chatMessages.map((message) => (
            <article key={message.id} className={`chat-bubble ${message.role === 'user' ? 'chat-user' : 'chat-assistant'}`}>
              <p>{message.text}</p>
              {message.results?.length ? (
                <div className="assistant-results">
                  {message.results.map((result) => (
                    <button key={result.spotId} className="assistant-result" onClick={() => setSelectedSpotId(result.spotId)}>
                      <span>{result.title}</span>
                      <span>Rs {Math.round(result.pricePerHour)}/h</span>
                    </button>
                  ))}
                </div>
              ) : null}
              {message.booking ? (
                <div className="assistant-booking-card">
                  <span>{message.booking.spotTitle}</span>
                  <span>PIN {message.booking.pin}</span>
                  <span>{message.booking.status}</span>
                </div>
              ) : null}
              {message.quickReplies?.length ? (
                <div className="chip-wrap compact">
                  {message.quickReplies.map((reply) => (
                    <button key={reply} className="chip chip-active" onClick={() => void sendChat(reply)}>
                      {reply}
                    </button>
                  ))}
                </div>
              ) : null}
            </article>
          ))}
        </div>

        <form
          className="chat-form"
          onSubmit={(event) => {
            event.preventDefault();
            void sendChat(chatInput);
          }}
        >
          <textarea
            className="chat-input"
            rows={3}
            value={chatInput}
            onChange={(event) => setChatInput(event.target.value)}
            placeholder="Find parking near Koramangala for tomorrow 9am to 12pm under Rs 50/hour..."
          />
          <button className="primary-button" type="submit" disabled={isChatBusy || !session}>
            Send to assistant
          </button>
        </form>
      </section>
    </div>
  );
}

function MetricCard({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="metric-card">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function InfoPill({ label, value }: { label: string; value: string }) {
  return (
    <div className="info-pill">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  );
}

function defaultStartLocal() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  date.setHours(9, 0, 0, 0);
  return toLocalInput(date);
}

function defaultEndLocal() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  date.setHours(12, 0, 0, 0);
  return toLocalInput(date);
}

function toLocalInput(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, '0');
  const day = `${date.getDate()}`.padStart(2, '0');
  const hours = `${date.getHours()}`.padStart(2, '0');
  const minutes = `${date.getMinutes()}`.padStart(2, '0');
  return `${year}-${month}-${day}T${hours}:${minutes}`;
}

function toIso(localValue: string) {
  return new Date(localValue).toISOString();
}

function formatDateTime(value: string) {
  return new Date(value).toLocaleString('en-IN', {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

function asErrorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Something went wrong';
}

export default App;
