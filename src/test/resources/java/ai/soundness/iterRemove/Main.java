import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<Integer> l=new ArrayList<>(List.of(1,2,3)); Iterator<Integer> it=l.iterator(); while(it.hasNext()) if(it.next()==2) it.remove();
        if(l.size()==2){
            System.out.println("MARK1");
        }
        if(l.get(1)==3){
            System.out.println("MARK2");
        }

    }
}
