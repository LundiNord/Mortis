import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int i=1; int r=i++ + ++i * i--;
        if(r==10){
            System.out.println("MARK1");
        }
        if(i==2){
            System.out.println("MARK2");
        }

    }
}
