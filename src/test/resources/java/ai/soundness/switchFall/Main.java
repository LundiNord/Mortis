import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
int r=0; switch(args.length){ case 0: r+=1; case 1: r+=2; break; case 2: r=10; break; default: r=20; }
        if(r==3){
            System.out.println("MARK1");
        }
        if(r==2){
            System.out.println("MARK2");
        }
        if(r==10){
            System.out.println("MARK3");
        }
        if(r==20){
            System.out.println("MARK4");
        }

    }
}
