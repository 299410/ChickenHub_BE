package com.chickenhub.shipment.service;

import com.chickenhub.shared.pagination.PageRequestDto;
import com.chickenhub.shared.pagination.PageResponse;
import com.chickenhub.shipment.domain.ShipmentStatus;
import com.chickenhub.shipment.dto.request.CancelShipmentRequest;
import com.chickenhub.shipment.dto.request.CreateShipmentRequest;
import com.chickenhub.shipment.dto.response.ShipmentResponse;

import java.time.LocalDate;

public interface ShipmentService {

    ShipmentResponse createShipment(CreateShipmentRequest request, Long actorUserId, String actorEmail);

    PageResponse<ShipmentResponse> getShipments(
            Long destinationStoreId, ShipmentStatus status, LocalDate plannedDeliveryDate, PageRequestDto pageRequest);

    ShipmentResponse getShipmentById(Long shipmentId, Long userStoreId, boolean isStoreStaff);

    ShipmentResponse startPacking(Long shipmentId);

    ShipmentResponse readyToDispatch(Long shipmentId);

    ShipmentResponse dispatch(Long shipmentId, Long performedByUserId, String performedByEmail);

    ShipmentResponse markDelivered(Long shipmentId);

    ShipmentResponse cancel(Long shipmentId, CancelShipmentRequest request);

    ShipmentResponse handleProviderStatusUpdate(String providerDeliveryId, String providerStatus);
}
