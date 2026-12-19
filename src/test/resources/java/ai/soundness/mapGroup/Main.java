import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Map<String,List<Integer>> g=new HashMap<>(); for(int i=0;i<4;i++) g.computeIfAbsent(i%2==0?"e":"o",k->new ArrayList<>()).add(i);
        if(g.get("e").size()==2){
            System.out.println("MARK1");
        }
        if(g.get("o").get(1)==3){
            System.out.println("MARK2");
        }

    }
}
