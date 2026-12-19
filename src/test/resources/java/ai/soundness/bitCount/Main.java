import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int x=0b1011; int c=0; while(x!=0){ c+=x&1; x>>=1; }
        if(c==3){
            System.out.println("MARK1");
        }
        if(x==0){
            System.out.println("MARK2");
        }

    }
}
