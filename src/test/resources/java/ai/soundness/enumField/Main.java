public class Main {
    public static void main(String[] args) {
        if(Co.G.v==2){
            System.out.println("MARK1");
        }
        if(Co.R.v==1){
            System.out.println("MARK2");
        }
        if(Co.values().length==2){
            System.out.println("MARK3");
        }
    }
}
enum Co{R(1),G(2); final int v; Co(int v){this.v=v;}}
