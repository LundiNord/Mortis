import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<Integer> l=new ArrayList<>(List.of(5,6,7)); l.remove(Integer.valueOf(7)); l.remove(0);
        if(l.size()==1&&l.get(0)==6){
            System.out.println("MARK1");
        }

    }
}
