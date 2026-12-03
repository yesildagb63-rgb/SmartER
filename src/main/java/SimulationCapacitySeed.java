import java.util.Random;
final class SimulationCapacitySeed {
 record Values(int beds,int doctors,int icu){}
 static Values seed(String id){Random r=new Random(id.hashCode());if(r.nextInt(5)==0)return new Values(0,0,0);return new Values(1+r.nextInt(60),1+r.nextInt(15),r.nextInt(12));}
}
