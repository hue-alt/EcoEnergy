package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.ChargerEntity;

public record ChargerData(Long id, String code, String name, String location, int powerKw, String connectorType) {

    public static ChargerData from(ChargerEntity entity) {
        return new ChargerData(entity.getId(), entity.getCode(), entity.getName(), entity.getLocation(), entity.getPowerKw(), entity.getConnectorType());
    }
}
