import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
List<Integer> l=new ArrayList<>(); new R().forEach(l::add);
        if(l.size()==2){
            System.out.println("MARK1");
        }
        if(R.n==2){
            System.out.println("MARK2");
        }

    }
}
class R implements Iterable<Integer>{ static int n; public Iterator<Integer> iterator(){ return new Iterator<>(){ public boolean hasNext(){ return n<2; } public Integer next(){ return n++; } }; } }