
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.businesslayer.BarberService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/barbers")
@RequiredArgsConstructor
@Profile("shop02-local")
public class BarberController {

    private final BarberService barberService;

    @PostMapping
    public ResponseEntity<BarberResponseDTO> addBarber(
            @Valid @RequestBody EmployeeFormDTO employeeForm
    ) {

        BarberResponseDTO response =
                barberService.createBarber(employeeForm);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<BarberResponseDTO>> getAllBarbers() {

        return ResponseEntity.ok(
                barberService.getAllBarbers()
        );
    }
}
