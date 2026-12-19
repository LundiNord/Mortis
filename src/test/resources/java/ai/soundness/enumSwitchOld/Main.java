import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int r=0; switch(E.values()[args.length%2]){ case A: r=1; break; case B: r=2; }
        if(r==1){
            System.out.println("MARK1");
        }
        if(r==2){
            System.out.println("MARK2");
        }

    }
}
enum E{ A,B }