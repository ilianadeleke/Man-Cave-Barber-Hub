package com.mancave.barberhub.appointments.presentationlayer.shophours;

import com.mancave.barberhub.appointments.businesslayer.shophours.ShopHoursService;
import com.mancave.barberhub.appointments.presentationlayer.shophours.ShopHoursDTO.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/shop-hours")
@RequiredArgsConstructor
public class ShopHoursController {
    private final ShopHoursService service;

    @GetMapping
    public Schedule get() {
        return service.get();
    }

    @PutMapping
    public Schedule update(@RequestBody Update request) {
        return service.update(request);
    }

    @PostMapping("/closed-dates")
    @ResponseStatus(HttpStatus.CREATED)
    public ClosedDate addClosedDate(@RequestBody ClosedDate request) {
        return service.addClosedDate(request);
    }

    @DeleteMapping("/closed-dates/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeClosedDate(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.removeClosedDate(date);
    }
}
