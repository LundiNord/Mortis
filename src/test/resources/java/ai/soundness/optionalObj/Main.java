public class Main {
    public static void main(String[] args) {
        B b=new B();
        java.util.Optional.of(b).get().v=4;
        if(b.v==4){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
