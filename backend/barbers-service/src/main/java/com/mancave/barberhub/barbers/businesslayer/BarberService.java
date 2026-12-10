
package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;
import com.mancave.barberhub.barbers.presentationlayer.BarberResponseDTO;

import java.util.List;

public interface BarberService {

    Barber addBarber(EmployeeFormDTO employeeForm);

    BarberResponseDTO createBarber(EmployeeFormDTO employeeForm);

    List<BarberResponseDTO> getAllBarbers();

    List<com.mancave.barberhub.barbers.presentationlayer.ActiveBarberDTO> getActiveBarbers();

}
