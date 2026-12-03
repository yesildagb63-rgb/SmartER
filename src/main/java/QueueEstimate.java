final class QueueEstimate {
    private QueueEstimate() {}
    static long minutes(int page, int pageSize, int index, int serviceMinutes, int desks) {
        if(page<0 || pageSize<1 || index<0 || index>=pageSize || serviceMinutes<1 || desks<1) throw new IllegalArgumentException();
        return ((long)page*pageSize+index)/desks*serviceMinutes;
    }
    public static void main(String[] args) {
        if(minutes(0,50,0,10,2)!=0 || minutes(1,50,0,10,2)!=250 || minutes(0,50,3,10,2)!=10) throw new AssertionError();
        System.out.println("QueueEstimate OK");
    }
}
