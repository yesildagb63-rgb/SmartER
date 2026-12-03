import java.util.Random;
/** Fictional, reproducible demonstration values, never actual hospital data. */
final class DemoCapacity {
 static CapacityCenter.Capacity seed(String id){Random r=new Random(id.hashCode()); if(r.nextInt(5)==0)return new CapacityCenter.Capacity(0,0,0); return new CapacityCenter.Capacity(1+r.nextInt(60),1+r.nextInt(15),r.nextInt(12));}
}
