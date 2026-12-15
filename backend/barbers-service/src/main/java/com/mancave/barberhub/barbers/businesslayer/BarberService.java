
package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.presentationlayer.ActiveBarberDTO;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;

import java.util.List;
import java.util.UUID;

public interface BarberService {

    Barber addBarber(EmployeeFormDTO employeeForm);

    BarberResponseDTO createBarber(EmployeeFormDTO employeeForm);

    List<BarberResponseDTO> getAllBarbers();

    List<ActiveBarberDTO> getActiveBarbers(UUID serviceId);
}
