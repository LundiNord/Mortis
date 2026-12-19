public class Main {
    public static void main(String[] args) {
        java.util.Map<String,B> m=new java.util.HashMap<>();
        B b=new B();
        m.put("a",b);
        m.get("a").v=5;
        if(b.v==5){
            System.out.println("MARK1");
        }
        if(m.get("a")==b){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
