
package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.businesslayer.BarberService;
import com.mancave.barberhub.barbers.businesslayer.EmployeeManagementService;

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
    private final EmployeeManagementService employeeManagementService;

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
    @PutMapping("/{id}")
    public BarberResponseDTO updateBarber(@PathVariable UUID id, @Valid @RequestBody EmployeeFormDTO form) {
        return employeeManagementService.update(id, form);
    }

    @GetMapping("/{id}/deactivation-preview")
    public DeactivationPreviewDTO previewDeactivation(@PathVariable UUID id) {
        return employeeManagementService.previewDeactivation(id);
    }

    @DeleteMapping("/{id}")
    public BarberResponseDTO deactivateBarber(@PathVariable UUID id,
                                               @RequestParam(defaultValue = "false") boolean confirmUpcoming) {
        return employeeManagementService.deactivate(id, confirmUpcoming);
    }
}
