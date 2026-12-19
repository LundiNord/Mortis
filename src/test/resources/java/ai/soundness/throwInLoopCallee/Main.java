public class Main {
    public static void main(String[] args) {
        int ok=0;
        for(int i=0;i<3;i++){
            try{
                g(i);
                ok++;
            }catch(IllegalStateException e){
                System.out.println("MARK1");
            }
        }
        if(ok==2){
            System.out.println("MARK2");
        }
    }
    static void g(int i){
        if(i==1){
            throw new IllegalStateException();
        }
    }
}
