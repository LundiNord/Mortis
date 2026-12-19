public class Main {
    public static void main(String[] args) {
        B b=new B();
        int i=0;
        while(i<args.length){
            if(b.v==1){
                System.out.println("MARK1");
            }
            b.v=1;
            i++;
        }
    }
}
class B{int v;}
