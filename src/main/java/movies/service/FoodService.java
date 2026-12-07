package movies.service;

import java.util.List;
import movies.entity.dto.FoodOrderDTO;
import movies.entity.vo.FoodProviderVO;
import movies.entity.vo.MenuItemVO;

public interface FoodService {
    List<FoodProviderVO> getProviders(String theaterId);
    List<MenuItemVO> getMenu(String theaterId, String providerId);
    String order(FoodOrderDTO request);
}
