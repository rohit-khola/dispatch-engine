package com.tomato.dispatch_engine.dispatch;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OfferExpirationScheduler {

    private final DispatchOfferRepository offerRepository;

    private final OfferExpirationService expirationService;

    public OfferExpirationScheduler(
            DispatchOfferRepository offerRepository,
            OfferExpirationService expirationService
    ) {
        this.offerRepository = offerRepository;
        this.expirationService = expirationService;
    }

    @Scheduled(fixedDelay = 1000)
    public void expireOffers() {

        var offerIds =
                offerRepository.findExpiredOfferIds();

        for (var offerId : offerIds) {

            try {

                expirationService.expireOffer(offerId);

            } catch (Exception e) {

                System.err.println(
                        "Expiration failed: "
                                + offerId
                                + " "
                                + e.getMessage()
                );
            }
        }
    }
}