
public class Patient {

    private int id;
    private String name;
    private int age;
    private int priority;
    private long arrivalOrder;

    public Patient(int id, String name, int age,
                   int priority, long arrivalOrder) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.priority = priority;
        this.arrivalOrder = arrivalOrder;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public int getPriority() {
        return priority;
    }

    public long getArrivalOrder() {
        return arrivalOrder;
    }
}
