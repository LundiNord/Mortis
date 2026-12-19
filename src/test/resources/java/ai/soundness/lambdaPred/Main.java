import java.util.*;
import java.util.function.*;
public class Main {
static int count(List<Integer> l, Predicate<Integer> p){ int c=0; for(int x:l) if(p.test(x)) c++; return c; }
    public static void main(String[] args) throws Exception {
int r=count(List.of(1,2,3,4),x->x%2==0);
        if(r==2){
            System.out.println("MARK1");
        }

    }
}
