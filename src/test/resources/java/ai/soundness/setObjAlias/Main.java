public class Main {
    public static void main(String[] args) {
        java.util.Set<B> m=new java.util.HashSet<>();
        B b=new B();
        m.add(b);
        for(B x:m){
            x.v=5;
        }
        if(b.v==5){
            System.out.println("MARK1");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
