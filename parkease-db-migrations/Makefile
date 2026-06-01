ifneq (,$(wildcard goose.env.local))
include goose.env.local
export
endif

SERVICES := identity listing booking payment notification trust

.PHONY: migrate-up-all migrate-down-all status-all validate-all $(SERVICES:%=migrate-up-%) $(SERVICES:%=migrate-down-%) $(SERVICES:%=status-%)

migrate-up-all: $(SERVICES:%=migrate-up-%)

migrate-down-all: $(SERVICES:%=migrate-down-%)

status-all: $(SERVICES:%=status-%)

validate-all:
	@for service in $(SERVICES); do \
		echo "Validating $$service migrations"; \
		goose -dir migrations/$$service validate; \
	done

migrate-up-%:
	goose -dir migrations/$* $(GOOSE_DRIVER) "$(GOOSE_DBSTRING)" up

migrate-down-%:
	goose -dir migrations/$* $(GOOSE_DRIVER) "$(GOOSE_DBSTRING)" down

status-%:
	goose -dir migrations/$* $(GOOSE_DRIVER) "$(GOOSE_DBSTRING)" status
