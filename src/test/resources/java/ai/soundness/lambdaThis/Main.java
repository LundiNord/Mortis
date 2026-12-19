import java.util.*;
import java.util.function.*;
public class Main {
int k; void go(){ Runnable r=()->{ this.k=3; }; r.run(); }
    public static void main(String[] args) throws Exception {
Main m=new Main(); m.go();
        if(m.k==3){
            System.out.println("MARK1");
        }

    }
}
