import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=0; for(int x:new R(3)) s+=x;
        if(s==3){
            System.out.println("MARK1");
        }

    }
}
class R implements Iterable<Integer>{ int n; R(int n){ this.n=n; } public Iterator<Integer> iterator(){ return new Iterator<>(){ int i=0; public boolean hasNext(){ return i<n; } public Integer next(){ return i++; } }; } }