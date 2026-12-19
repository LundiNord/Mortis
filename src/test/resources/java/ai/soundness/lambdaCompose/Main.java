import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Function<Integer,Integer> a=x->x+1; int r=a.andThen(x->x*2).apply(3);
        if(r==8){
            System.out.println("MARK1");
        }

    }
}
