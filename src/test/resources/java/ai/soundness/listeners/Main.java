public class Main {
    static int n;
    public static void main(String[] args) {
        Ev e=new Ev();
        e.on(()->n++);
        e.fire();
        if(n==1){
            System.out.println("MARK1");
        }
    }
}
class Ev{Runnable r; void on(Runnable r){this.r=r;} void fire(){
        if(r!=null){
            r.run();
        }
}}
