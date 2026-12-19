public class Main {
    public static void main(String[] args) {
        for(int i=0;i<3;i++){
            int t=0;
            if(i==2){
                t=1;
                System.out.println("MARK1");
            }
            if(t==1){
                System.out.println("MARK2");
            }
        }
    }
}
