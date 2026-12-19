import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; List<Integer> l=new ArrayList<>(List.of(1,2,3)); try { for(Integer i:l){ l.remove(i); } } catch(ConcurrentModificationException e){ s=2; }
        if(s==2){
            System.out.println("MARK1");
        }

    }
}
