import java.util.*;
/** Synthetic batch allocation; critical patients first, then nearest available hospital. */
final class DisasterAllocation {
 record Site(String id,int beds,double distance){}
 record Result(int critical,int urgent,int normal,int unassigned,Map<String,Integer> assigned){}
 static Result allocate(int critical,int urgent,int normal,List<Site> sites){var q=new PriorityQueue<Site>(Comparator.comparingDouble(Site::distance).thenComparing(Site::id));for(var s:sites)if(s.beds()>0)q.add(s);int[] served=new int[3],counts={critical,urgent,normal};var assigned=new LinkedHashMap<String,Integer>();for(int p=0;p<3;p++){int left=counts[p];while(left>0&&!q.isEmpty()){var s=q.remove();int n=Math.min(left,s.beds());left-=n;served[p]+=n;assigned.merge(s.id(),n,Integer::sum);if(s.beds()>n)q.add(new Site(s.id(),s.beds()-n,s.distance()));}}return new Result(served[0],served[1],served[2],critical+urgent+normal-served[0]-served[1]-served[2],Map.copyOf(assigned));}
 public static void main(String[] args){var r=allocate(5,4,3,List.of(new Site("A",3,1),new Site("B",4,2)));if(r.critical()!=5||r.urgent()!=2||r.normal()!=0||r.unassigned()!=5)throw new AssertionError(r);System.out.println("DisasterAllocation PASS");}
}
