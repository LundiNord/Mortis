public class Main {
    public static void main(String[] args) {
        H[] a={new H(),new G()};
        int s=0;
        for(H h:a){
            s+=h.f();
        }
        if(s==3){
            System.out.println("MARK1");
        }
    }
}
class H{int f(){
        System.out.println("MARK2");
        return 1;
}}
class G extends H{int f(){
        System.out.println("MARK3");
        return 2;
}}
