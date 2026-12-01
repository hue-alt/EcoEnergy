package com.ecoenergy.ecoenergyapi.api;

import com.ecoenergy.ecoenergyapi.domain.booking.ChargerEntity;
import com.ecoenergy.ecoenergyapi.domain.booking.ChargerRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ChargerController {

    private final ChargerRepository chargerRepository;

    public ChargerController(ChargerRepository chargerRepository) {
        this.chargerRepository = chargerRepository;
    }

    @GetMapping("/chargers")
    public List<ChargerData> getChargers() {
        List<ChargerEntity> entities = chargerRepository.findAllByOrderByIdAsc();
        List<ChargerData> result = new ArrayList<>();
        for (ChargerEntity entity : entities) {
            result.add(ChargerData.from(entity));
        }
        return result;
    }
}
