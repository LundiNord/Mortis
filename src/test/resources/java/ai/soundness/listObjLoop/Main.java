public class Main {
    public static void main(String[] args) {
        java.util.List<B> l=new java.util.ArrayList<>();
        B b=new B();
        l.add(b);
        l.add(new B());
        for(B x:l){
            x.v++;
        }
        if(b.v==1){
            System.out.println("MARK1");
        }
        for(int i=0;i<l.size();i++){
            l.get(i).v=7;
        }
        if(b.v==7){
            System.out.println("MARK2");
        }
    }
}
class B{int v; B next; void inc(){v++;}}
