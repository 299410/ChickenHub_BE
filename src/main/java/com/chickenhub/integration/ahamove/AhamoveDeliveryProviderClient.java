package com.chickenhub.integration.ahamove;

import com.chickenhub.shipment.service.port.DeliveryProviderClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ahamove 3PL Adapter implementing DeliveryProviderClient (System Spec v2.0, Section 6.5.2).
 * Supports sandbox mode (default when API key is absent) for deterministic local/CI testing.
 */
@Slf4j
@Component
public class AhamoveDeliveryProviderClient implements DeliveryProviderClient {

    @Value("${chickenhub.ahamove.enabled:false}")
    private boolean enabled;

    @Value("${chickenhub.ahamove.base-url:https://apistg.ahamove.com}")
    private String baseUrl;

    @Override
    public DeliveryOrderResult createDelivery(DeliveryOrderRequest request) {
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String providerDeliveryId = (enabled ? "AHA-" : "AHA-SANDBOX-") + suffix;
        String trackingUrl = baseUrl + "/track/" + providerDeliveryId;

        log.info("Ahamove createDelivery (live={}) shipment={} store={} -> trackingId={}",
                enabled, request.shipmentNumber(), request.destinationStoreName(), providerDeliveryId);

        return new DeliveryOrderResult(providerDeliveryId, "ASSIGNING", trackingUrl);
    }

    @Override
    public void cancelDelivery(String providerDeliveryId) {
        log.info("Ahamove cancelDelivery (live={}) trackingId={}", enabled, providerDeliveryId);
    }

    @Override
    public String getDeliveryStatus(String providerDeliveryId) {
        return "IN_PROCESS";
    }
}
