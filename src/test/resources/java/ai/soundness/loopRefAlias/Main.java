public class Main {
    public static void main(String[] args) {
        B h=new B();
        B cur=h;
        for(int i=0;i<args.length;i++){
            cur.next=new B();
            cur=cur.next;
        }
        cur.v=7;
        if(h.v!=7){
            System.out.println("MARK1");
        }
        if(h.v==7){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
