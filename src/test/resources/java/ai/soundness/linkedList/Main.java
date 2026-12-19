public class Main {
    public static void main(String[] args) {
        LL l=new LL();
        l.add(1);
        l.add(2);
        if(l.size==2){
            System.out.println("MARK1");
        }
        if(l.head.next!=null){
            System.out.println("MARK2");
        }
        if(l.head.next.v==2){
            System.out.println("MARK3");
        }
    }
}
class Nd{int v; Nd next; Nd(int v){this.v=v;}}
class LL{Nd head; int size; void add(int v){
        if(head==null){
            head=new Nd(v);
        }else{
            Nd c=head;
            while(c.next!=null){
                c=c.next;
            }
            c.next=new Nd(v);
        }
        size++;
}}
