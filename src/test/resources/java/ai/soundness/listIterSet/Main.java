import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<Integer> l=new ArrayList<>(List.of(1,2)); ListIterator<Integer> it=l.listIterator(); it.next(); it.set(9);
        if(l.get(0)==9){
            System.out.println("MARK1");
        }

    }
}
