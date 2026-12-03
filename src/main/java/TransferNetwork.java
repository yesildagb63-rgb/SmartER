import java.util.*;
/** Directed graph of road-route estimates, not a clinical routing system. */
public final class TransferNetwork {
 public record Edge(int to,double seconds,double metres) {}
 public record Path(List<Integer> nodes,double seconds,double metres) {}
 private record Step(int node,double seconds) {}
 private final List<List<Edge>> edges=new ArrayList<>();
 public TransferNetwork(int n){if(n<1)throw new IllegalArgumentException();for(int i=0;i<n;i++)edges.add(new ArrayList<>());}
 public void add(int a,int b,double seconds,double metres){if(a==b||!Double.isFinite(seconds)||seconds<0||!Double.isFinite(metres)||metres<0)throw new IllegalArgumentException();edges.get(a).add(new Edge(b,seconds,metres));}
 public List<Path> rank(int source,boolean[] eligible){int n=edges.size();if(eligible.length!=n)throw new IllegalArgumentException();double[] d=new double[n],m=new double[n];int[] prev=new int[n];Arrays.fill(d,Double.POSITIVE_INFINITY);Arrays.fill(prev,-1);d[source]=0;var q=new PriorityQueue<Step>(Comparator.comparingDouble(Step::seconds).thenComparingInt(Step::node));q.add(new Step(source,0));while(!q.isEmpty()){var s=q.poll();int u=s.node();if(s.seconds()!=d[u])continue;for(var e:edges.get(u)){double alt=d[u]+e.seconds();if(alt<d[e.to()]){d[e.to()]=alt;m[e.to()]=m[u]+e.metres();prev[e.to()]=u;q.add(new Step(e.to(),alt));}}}var out=new ArrayList<Path>();for(int i=0;i<n;i++)if(i!=source&&eligible[i]&&Double.isFinite(d[i])){var p=new LinkedList<Integer>();for(int v=i;v!=-1;v=prev[v])p.addFirst(v);out.add(new Path(List.copyOf(p),d[i],m[i]));}out.sort(Comparator.comparingDouble(Path::seconds));return List.copyOf(out);}
}
