import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
T t=new T(); t.start(); t.join();
        if(t.r==3){
            System.out.println("MARK1");
        }
        if(T.g==4){
            System.out.println("MARK2");
        }

    }
}
class T extends Thread{ int r; static int g; public void run(){ r=3; g=4; } }