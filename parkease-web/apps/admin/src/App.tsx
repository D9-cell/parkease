import { useEffect, useMemo, useState } from 'react';
import { serviceFetch } from '@parkease/api-client';
import type { AuthSession, BootstrapSnapshot, BookingView, HostMetrics } from '@parkease/api-client';
import { MetricCard, Surface } from '@parkease/ui';
import { asErrorMessage, formatDateTime } from '@parkease/utils';

type PaymentSummary = {
  bookingId: string;
  totalAmount: number;
  platformFee: number;
  tds: number;
  hostPayout: number;
  currency: string;
  invoiceNumber: string;
  invoicePath: string;
  ledger: Array<{
    eventType: string;
    amount: number;
    status: string;
    createdAt: string;
    metadata: string;
  }>;
};

type ReviewWindow = {
  bookingId: string;
  spotTitle: string;
  hostName: string;
  completedAt: string;
  closesAt: string;
};

type Review = {
  id: string;
  bookingId: string;
  rating: number;
  comment: string;
  createdAt: string;
};

type Dispute = {
  id: string;
  bookingId: string;
  reason: string;
  status: string;
  createdAt: string;
};

type NotificationPreview = {
  channel: string;
  eventType: string;
  templateName: string;
  generatedAt: string;
};

function App() {
  const [bootstrap, setBootstrap] = useState<BootstrapSnapshot | null>(null);
  const [session, setSession] = useState<AuthSession | null>(null);
  const [hostMetrics, setHostMetrics] = useState<HostMetrics | null>(null);
  const [hostSpots, setHostSpots] = useState<any[]>([]);
  const [hostBookings, setHostBookings] = useState<BookingView[]>([]);
  const [reviewWindows, setReviewWindows] = useState<ReviewWindow[]>([]);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [disputes, setDisputes] = useState<Dispute[]>([]);
  const [paymentSummary, setPaymentSummary] = useState<PaymentSummary | null>(null);
  const [notificationPreviews, setNotificationPreviews] = useState<NotificationPreview[]>([]);
  const [errorMessage, setErrorMessage] = useState('');

  const hostCapableUsers = useMemo(
    () => (bootstrap?.demoUsers ?? []).filter((user) => user.roles.includes('HOST') || user.roles.includes('ADMIN')),
    [bootstrap],
  );

  useEffect(() => {
    void loadBootstrap();
  }, []);

  useEffect(() => {
    if (!bootstrap || session || hostCapableUsers.length === 0) {
      return;
    }
    void login(hostCapableUsers[0].id);
  }, [bootstrap, hostCapableUsers, session]);

  useEffect(() => {
    if (!session) {
      return;
    }
    void loadAdminData(session);
  }, [session?.token]);

  async function loadBootstrap() {
    try {
      const data = await serviceFetch<BootstrapSnapshot>('search', '/api/v1/bootstrap');
      setBootstrap(data);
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
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  async function loadAdminData(activeSession: AuthSession) {
    try {
      const [metrics, spots, bookings, windows, existingReviews, existingDisputes, notifications] = await Promise.all([
        serviceFetch<HostMetrics>('analytics', '/api/v1/dashboard/host', {}, activeSession.token),
        serviceFetch<any[]>('listing', '/api/v1/host/spots', {}, activeSession.token),
        serviceFetch<BookingView[]>('booking', '/api/v1/host/bookings', {}, activeSession.token),
        serviceFetch<ReviewWindow[]>('trust', '/api/v1/reviews/window', {}, activeSession.token),
        serviceFetch<Review[]>('trust', '/api/v1/reviews', {}, activeSession.token),
        serviceFetch<Dispute[]>('trust', '/api/v1/disputes', {}, activeSession.token),
        serviceFetch<NotificationPreview[]>('notification', '/internal/notification/previews')
      ]);
      setHostMetrics(metrics);
      setHostSpots(spots);
      setHostBookings(bookings);
      setReviewWindows(windows);
      setReviews(existingReviews);
      setDisputes(existingDisputes);
      setNotificationPreviews(notifications);
      if (bookings[0]) {
        const payment = await serviceFetch<PaymentSummary>('payment', `/api/v1/payments/bookings/${bookings[0].bookingId}`);
        setPaymentSummary(payment);
      }
    } catch (error) {
      setErrorMessage(asErrorMessage(error));
    }
  }

  return (
    <div className="admin-shell">
      <header className="hero-card">
        <div>
          <p className="eyebrow">ParkEase Admin</p>
          <h1>Operational console across listing, booking, payment, trust, analytics, AI, and notification slices.</h1>
          <p className="hero-copy">This app follows the split service layout and gives a seeded local console for hosts and admins.</p>
        </div>
        <div className="hero-stats">
          <MetricCard label="Cities" value={bootstrap?.seedSummary.cityCount ?? 0} />
          <MetricCard label="Sub-areas" value={bootstrap?.seedSummary.subAreaCount ?? 0} />
          <MetricCard label="Spots" value={bootstrap?.seedSummary.spotCount ?? 0} />
          <MetricCard label="Bookings" value={bootstrap?.seedSummary.bookingCount ?? 0} />
        </div>
      </header>

      {errorMessage ? <div className="error-banner">{errorMessage}</div> : null}

      <div className="admin-grid">
        <Surface eyebrow="Session" title="Host or admin identity" badge={session?.user.roles.join(', ') ?? 'No session'}>
          <label className="field-label">
            Active admin user
            <select className="field" value={session?.user.id ?? ''} onChange={(event) => void login(event.target.value)}>
              {hostCapableUsers.map((user) => (
                <option key={user.id} value={user.id}>{user.fullName} · {user.roles.join(', ')}</option>
              ))}
            </select>
          </label>
          {session ? (
            <div className="identity-card">
              <div>
                <p className="identity-name">{session.user.fullName}</p>
                <p className="identity-meta">{session.user.phone}</p>
              </div>
              <div className="identity-stats">
                <span>Wallet Rs {Math.round(session.user.walletBalance)}</span>
                <span>Rating {session.user.rating.toFixed(1)}</span>
              </div>
            </div>
          ) : null}
        </Surface>

        <div className="admin-board">
          <Surface eyebrow="Analytics" title="Host dashboard metrics" badge={hostMetrics ? 'Live' : 'Waiting'}>
            {hostMetrics ? (
              <div className="hero-stats compact-stats">
                <MetricCard label="Active spots" value={hostMetrics.activeSpots} />
                <MetricCard label="Total bookings" value={hostMetrics.totalBookings} />
                <MetricCard label="Revenue" value={`Rs ${Math.round(hostMetrics.monthlyRevenue)}`} />
                <MetricCard label="Utilization" value={`${Number(hostMetrics.utilizationPercent).toFixed(1)}%`} />
              </div>
            ) : <div className="empty-state">No host metrics loaded.</div>}
          </Surface>

          <Surface eyebrow="Listings" title="Host inventory" badge={`${hostSpots.length} spots`}>
            <div className="admin-list">
              {hostSpots.slice(0, 6).map((spot) => (
                <div className="admin-card" key={spot.id}>
                  <p className="booking-title">{spot.title}</p>
                  <p className="booking-meta">{spot.accessType} · Rs {Math.round(spot.pricePerHour)}/h · {spot.rating.toFixed(1)} rating</p>
                </div>
              ))}
            </div>
          </Surface>

          <Surface eyebrow="Bookings" title="Host-side reservations" badge={`${hostBookings.length} bookings`}>
            <div className="admin-list">
              {hostBookings.slice(0, 5).map((booking) => (
                <div className="admin-card" key={booking.bookingId}>
                  <p className="booking-title">{booking.spotTitle}</p>
                  <p className="booking-meta">{booking.status} · {booking.driverName} · {formatDateTime(booking.startTime)}</p>
                </div>
              ))}
            </div>
          </Surface>

          <Surface eyebrow="Payments" title="Ledger preview" badge={paymentSummary?.currency ?? 'INR'}>
            {paymentSummary ? (
              <div className="admin-list">
                <div className="admin-card">
                  <p className="booking-title">{paymentSummary.invoiceNumber}</p>
                  <p className="booking-meta">Total Rs {Math.round(paymentSummary.totalAmount)} · Payout Rs {Math.round(paymentSummary.hostPayout)}</p>
                </div>
                {paymentSummary.ledger.map((entry) => (
                  <div className="admin-card" key={`${entry.eventType}-${entry.createdAt}`}>
                    <p className="booking-title">{entry.eventType}</p>
                    <p className="booking-meta">{entry.status} · Rs {Math.round(entry.amount)} · {formatDateTime(entry.createdAt)}</p>
                  </div>
                ))}
              </div>
            ) : <div className="empty-state">Payment summary appears for the first host booking.</div>}
          </Surface>

          <Surface eyebrow="Trust" title="Reviews and disputes" badge={`${reviews.length} reviews / ${disputes.length} disputes`}>
            <div className="admin-list">
              {reviewWindows.slice(0, 3).map((window) => (
                <div className="admin-card" key={window.bookingId}>
                  <p className="booking-title">{window.spotTitle}</p>
                  <p className="booking-meta">Review window closes {formatDateTime(window.closesAt)}</p>
                </div>
              ))}
              {disputes.slice(0, 3).map((dispute) => (
                <div className="admin-card" key={dispute.id}>
                  <p className="booking-title">Dispute {dispute.status}</p>
                  <p className="booking-meta">{dispute.reason}</p>
                </div>
              ))}
            </div>
          </Surface>

          <Surface eyebrow="Notifications" title="Dispatch previews" badge={`${notificationPreviews.length} generated`}>
            <div className="admin-list">
              {notificationPreviews.map((preview) => (
                <div className="admin-card" key={`${preview.channel}-${preview.eventType}`}>
                  <p className="booking-title">{preview.channel} · {preview.eventType}</p>
                  <p className="booking-meta">{preview.templateName} · {formatDateTime(preview.generatedAt)}</p>
                </div>
              ))}
            </div>
          </Surface>
        </div>
      </div>
    </div>
  );
}

export default App;