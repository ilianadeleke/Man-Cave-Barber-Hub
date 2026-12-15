
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.businesslayer.BarberService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import com.mancave.barberhub.barbers.businesslayer.EmployeeCreationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/barbers")
@RequiredArgsConstructor
public class BarberController {

    private final BarberService barberService;
    private final EmployeeCreationService employeeCreationService;

    @PostMapping
    public ResponseEntity<BarberResponseDTO> addBarber(
            @Valid @RequestBody EmployeeFormDTO employeeForm
    ) {

        BarberResponseDTO response =
                employeeCreationService.create(employeeForm);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/active")
    public List<ActiveBarberDTO> getActiveBarbers(@RequestParam(required = false) UUID serviceId) {
        return barberService.getActiveBarbers(serviceId);
    }

    @GetMapping
    public ResponseEntity<List<BarberResponseDTO>> getAllBarbers() {

        return ResponseEntity.ok(
                barberService.getAllBarbers()
        );
    }
}
