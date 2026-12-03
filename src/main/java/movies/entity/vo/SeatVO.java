package movies.entity.vo;

import movies.entity.Money;
import movies.entity.enums.AccessibilityType;
import movies.entity.enums.SeatCategory;
import movies.entity.po.area.Seat;

import java.util.List;

// One seat on the seat map. priceText is a plain amount such as "22.00". status 0 = free, 1 = taken.
public class SeatVO {

    public static final int FREE = 0;
    public static final int TAKEN = 1;

    private String seatId;
    private String label;
    private String row;
    private int number;
    private SeatCategory category;
    private List<String> facilities;
    private AccessibilityType accessibilityType;
    private String priceText;
    private int status;

    public static SeatVO from(Seat seat, Money price, boolean taken) {
        SeatVO vo = new SeatVO();
        vo.setSeatId(seat.getSeatId());
        vo.setLabel(seat.getLabel());
        vo.setRow(seat.getRow());
        vo.setNumber(seat.getNumber());
        vo.setCategory(seat.getCategory());
        vo.setFacilities(seat.getFacilities());
        vo.setAccessibilityType(seat.getAccessibilityType());
        vo.setPriceText(price.toString());
        vo.setStatus(taken ? TAKEN : FREE);
        return vo;
    }

    public boolean isFree() { return status == FREE; }

    public String getSeatId() { return seatId; }
    public void setSeatId(String seatId) { this.seatId = seatId; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getRow() { return row; }
    public void setRow(String row) { this.row = row; }

    public int getNumber() { return number; }
    public void setNumber(int number) { this.number = number; }

    public SeatCategory getCategory() { return category; }
    public void setCategory(SeatCategory category) { this.category = category; }

    public List<String> getFacilities() { return facilities; }
    public void setFacilities(List<String> facilities) { this.facilities = facilities; }

    public AccessibilityType getAccessibilityType() { return accessibilityType; }
    public void setAccessibilityType(AccessibilityType accessibilityType) { this.accessibilityType = accessibilityType; }

    public String getPriceText() { return priceText; }
    public void setPriceText(String priceText) { this.priceText = priceText; }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}
