import java.util.*;
public class Main {

    public static void main(String[] args) {
 Scanner in=new Scanner(System.in);
 int n=args.length;
TreeMap<Integer,Integer> t=new TreeMap<>(); t.put(n,1); TreeSet<Integer> s=new TreeSet<>(); s.add(n);
        if(t.floorKey(0)==null){
            System.out.println("MARK1");
        }
        if(t.floorKey(0)!=null){
            System.out.println("MARK2");
        }
        if(s.higher(0)==null){
            System.out.println("MARK3");
        }
        if(s.higher(0)!=null){
            System.out.println("MARK4");
        }
        if(t.firstEntry()!=null){
            System.out.println("MARK5");
        }
        if(t.get(1)==null){
            System.out.println("MARK6");
        }

    }
}
