import java.util.*;
import java.util.function.*;
public class Main {

    public static void main(String[] args) throws Exception {
Node h=null; for(int i=0;i<3;i++){ Node n=new Node(); n.v=i; n.next=h; h=n; } int s=0; while(h!=null){ s=s*10+h.v; h=h.next; }
        if(s==210){
            System.out.println("MARK1");
        }

    }
}
class Node{ int v; Node next; }