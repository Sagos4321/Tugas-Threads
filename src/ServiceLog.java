public class ServiceLog {
    private int id;
    private String deviceName;
    private String status;
    private int estimatedCost;

    public ServiceLog(int id, String deviceName, String status, int estimatedCost) {
        this.id = id;
        this.deviceName = deviceName;
        this.status = status;
        this.estimatedCost = estimatedCost;
    }

    public ServiceLog(String deviceName, String status, int estimatedCost) {
        this(0, deviceName, status, estimatedCost);
    }

    public int getId() { return id; }
    public String getDeviceName() { return deviceName; }
    public String getStatus() { return status; }
    public int getEstimatedCost() { return estimatedCost; }
}