package movies.service;

import movies.entity.dto.CustomerRegistrationDTO;
import movies.entity.dto.LoginDTO;
import movies.entity.vo.CustomerVO;

public interface AccountService {
    CustomerVO login(LoginDTO request);
    CustomerVO register(CustomerRegistrationDTO request);
}
