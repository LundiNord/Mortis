public class Main {
    public static void main(String[] args) {
        B b=new B();
        b.setV(args.length);
        if(b.getV()==0){
            System.out.println("MARK1");
        }
        if(b.getV()==2){
            System.out.println("MARK2");
        }
    }
}
class B{private int v; void setV(int x){v=x;} int getV(){return v;}}
