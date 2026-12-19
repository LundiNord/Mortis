import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Node a=new Node(); a.next=a; a.next.next.v=5;
        if(a.v==5){
            System.out.println("MARK1");
        }

    }
}
class Node{ int v; Node next; }