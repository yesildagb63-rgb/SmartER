import java.util.*;

/** Synthetic, local educational model. No clinical decisions or real patient records. */
public final class HospitalSimulation {
    public record Hospital(String name, int beds, int doctors, int occupied) {
        public Hospital { if(name==null || beds<0 || doctors<0 || occupied<0 || occupied>beds) throw new IllegalArgumentException("Invalid capacity"); }
        public int available(){return beds-occupied;}
    }
    public record Edge(int to,int minutes) {}
    public record Route(List<Integer> nodes,long minutes) {}
    public record Outcome(int served,int remaining,double averageWait,int maxWait) {}
    private record Step(int node,long distance) {}
    private final List<Hospital> hospitals=new ArrayList<>();
    private final List<List<Edge>> graph=new ArrayList<>();
    public int add(Hospital h){hospitals.add(h);graph.add(new ArrayList<>());return hospitals.size()-1;}
    public void update(int i,Hospital h){hospitals.set(i,h);}
    public List<Hospital> hospitals(){return List.copyOf(hospitals);}
    public List<Edge> edges(int i){return List.copyOf(graph.get(i));}
    public void connect(int a,int b,int minutes){if(a==b||minutes<=0)throw new IllegalArgumentException("Invalid edge");graph.get(a);graph.get(b);graph.get(a).add(new Edge(b,minutes));graph.get(b).add(new Edge(a,minutes));}
    public Optional<Route> nearest(int source){
        int n=hospitals.size(); if(source<0||source>=n)throw new IllegalArgumentException("Invalid source");
        long[] d=new long[n];Arrays.fill(d,Long.MAX_VALUE);int[] prev=new int[n];Arrays.fill(prev,-1);
        PriorityQueue<Step> q=new PriorityQueue<>(Comparator.comparingLong(Step::distance).thenComparingInt(Step::node));d[source]=0;q.add(new Step(source,0));
        while(!q.isEmpty()) {Step s=q.poll();int u=s.node();if(s.distance()!=d[u])continue;
            Hospital h=hospitals.get(u);if(u!=source&&h.available()>0&&h.doctors()>0){LinkedList<Integer> path=new LinkedList<>();for(int v=u;v!=-1;v=prev[v])path.addFirst(v);return Optional.of(new Route(List.copyOf(path),d[u]));}
            for(Edge e:graph.get(u)){long alt=d[u]+e.minutes();if(alt<d[e.to()]){d[e.to()]=alt;prev[e.to()]=u;q.add(new Step(e.to(),alt));}}
        }return Optional.empty();
    }
    public static HospitalSimulation demo(){HospitalSimulation s=new HospitalSimulation();s.add(new Hospital("Central",100,8,100));s.add(new Hospital("North",60,4,60));s.add(new Hospital("East",80,6,50));s.add(new Hospital("West",40,3,25));s.add(new Hospital("South",70,5,60));s.connect(0,1,4);s.connect(1,2,5);s.connect(0,2,15);s.connect(0,3,12);s.connect(3,4,3);s.connect(2,4,8);return s;}
    public static Outcome disaster(int count,int doctors,boolean priority){
        if(count<1||count>100000||doctors<1||doctors>1000)throw new IllegalArgumentException("Invalid simulation size");
        Random r=new Random(42);MyPriorityQueue heap=new MyPriorityQueue();MyQueue fifo=new MyQueue();
        for(int i=0;i<count;i++){Patient p=new Patient(i+1,"Synthetic "+(i+1),30,1+r.nextInt(3),i);if(priority)heap.enqueue(p);else fifo.enqueue(p);}
        long sum=0;int max=0,critical=0;for(int i=0;i<count;i++){Patient p=priority?heap.dequeue():fifo.dequeue();int wait=(i/doctors)*10;if(p.getPriority()==1){sum+=wait;max=Math.max(max,wait);critical++;}}
        return new Outcome(count,0,critical==0?0:(double)sum/critical,max);
    }
}
