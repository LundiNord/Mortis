public class Main {
    public static void main(String[] args) {
        B a=new B();
        B b=new B();
        if(b.id==2){
            System.out.println("MARK1");
        }
        if(a.id==1){
            System.out.println("MARK2");
        }
    }
}
class B{static int next=0; int id; B(){id=++next;}}
