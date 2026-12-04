
package com.mancave.barberhub.barbers.businesslayer;

import com.mancave.barberhub.barbers.dataaccesslayer.Barber;
import com.mancave.barberhub.barbers.presentationlayer.EmployeeFormDTO;

public interface BarberService {

    Barber addBarber(EmployeeFormDTO employeeForm);

}
