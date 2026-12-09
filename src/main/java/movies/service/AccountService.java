package movies.service;

import movies.entity.dto.CustomerRegistrationDTO;
import movies.entity.dto.LoginDTO;
import movies.entity.vo.CustomerVO;
import movies.entity.vo.AccountProfile;

public interface AccountService {
    CustomerVO login(LoginDTO request);
    CustomerVO register(CustomerRegistrationDTO request);

    AccountProfile getProfile(String customerId);
    AccountProfile updateProfile(String customerId, String name, String email);
    AccountProfile changePassword(String customerId, char[] currentPassword, char[] newPassword, char[] confirmPassword);
    AccountProfile cancelMembership(String customerId);
}
