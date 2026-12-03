package movies.entity.vo;

import movies.entity.Money;
import movies.entity.po.area.ParkingSpace;

// One parking space of a drive-in double feature. priceText is a plain amount; status 0 = free, 1 = taken.
public class ParkingSpaceVO {

    public static final int FREE = 0;
    public static final int TAKEN = 1;

    private String spaceId;
    private String label;
    private String priceText;
    private int status;

    public static ParkingSpaceVO from(ParkingSpace space, Money price, boolean taken) {
        ParkingSpaceVO vo = new ParkingSpaceVO();
        vo.setSpaceId(space.getSpaceId());
        vo.setLabel(space.getLabel());
        vo.setPriceText(price.toString());
        vo.setStatus(taken ? TAKEN : FREE);
        return vo;
    }

    public boolean isFree() { return status == FREE; }

    public String getSpaceId() { return spaceId; }
    public void setSpaceId(String spaceId) { this.spaceId = spaceId; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getPriceText() { return priceText; }
    public void setPriceText(String priceText) { this.priceText = priceText; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
