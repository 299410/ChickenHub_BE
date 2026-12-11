package com.chickenhub.shipment.service.port;

/**
 * Provider-neutral delivery client interface (System Spec v2.0, Section 6.5.2).
 * Core shipment domain does not import Ahamove-specific DTOs.
 */
public interface DeliveryProviderClient {

    record DeliveryOrderRequest(
            Long shipmentId,
            String shipmentNumber,
            Long destinationStoreId,
            String destinationStoreName,
            String destinationAddress
    ) {}

    record DeliveryOrderResult(
            String providerDeliveryId,
            String providerStatus,
            String trackingUrl
    ) {}

    DeliveryOrderResult createDelivery(DeliveryOrderRequest request);

    void cancelDelivery(String providerDeliveryId);

    String getDeliveryStatus(String providerDeliveryId);
}
