import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; Map<Integer,Integer> l=new HashMap<>(); l.put(1,1); l.put(2,2); try { for(Integer i:l.keySet()){ l.remove(i); } } catch(ConcurrentModificationException e){ s=2; }
        if(s==2){
            System.out.println("MARK1");
        }

    }
}
