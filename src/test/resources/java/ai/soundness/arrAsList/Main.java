public class Main {
    public static void main(String[] args) {
        java.util.List<Integer> l=java.util.Arrays.asList(1,2,3);
        if(l.size()==3){
            System.out.println("MARK1");
        }
        if(l.contains(2)){
            System.out.println("MARK2");
        }
        if(l.get(1)==2){
            System.out.println("MARK3");
        }
    }
}
