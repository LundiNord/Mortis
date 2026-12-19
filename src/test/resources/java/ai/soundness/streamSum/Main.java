import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int s=Arrays.stream(new int[]{1,2,3}).map(x->x*2).sum(); long c=List.of(1,2,3).stream().filter(x->x>1).count();
        if(s==12){
            System.out.println("MARK1");
        }
        if(c==2){
            System.out.println("MARK2");
        }

    }
}
