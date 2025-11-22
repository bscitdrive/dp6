import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.AbstractInputStreamContent;
import com.google.api.client.http.InputStreamContent;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import com.google.api.services.drive.model.Permission;
import com.google.api.services.drive.model.PermissionList;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;

public class GDrive_IAM {
	private static final JsonFactory JSON_FACTORY=JacksonFactory.getDefaultInstance();
	//Directory to store user credentials for this application
	private static final java.io.File CREDENTIALS_FOLDER=new java.io.File("C:\\DSCC_Credentials");
	
	private static final List<String> SCOPES=Collections.singletonList(DriveScopes.DRIVE);
	
	//-----------------AUTHENTICATION----------------------------------
	private static Credential getCredentials(final NetHttpTransport HTTP_TRANSPORT)throws IOException{
		java.io.File clientSecretFilePath=new java.io.File("C:\\DSCC_Credentials\\client_secret.json");
		if (!clientSecretFilePath.exists()) {
			throw new FileNotFoundException("Credentials File not found...");
		}
		try(InputStream in = new FileInputStream(clientSecretFilePath)){
			GoogleClientSecrets clientSecrets=GoogleClientSecrets.load(JSON_FACTORY,new InputStreamReader(in));
			GoogleAuthorizationCodeFlow flow=new GoogleAuthorizationCodeFlow.Builder(
					HTTP_TRANSPORT,JSON_FACTORY,clientSecrets,SCOPES)
					.setDataStoreFactory(new FileDataStoreFactory(CREDENTIALS_FOLDER))
					.setAccessType("offline")
					.build();
			return new AuthorizationCodeInstalledApp(flow,new LocalServerReceiver()).authorize("user");
		}
	}
	
	public static void main(String[] args) throws IOException, GeneralSecurityException {
		final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        Credential credential = getCredentials(HTTP_TRANSPORT);

        Drive service = new Drive.Builder(HTTP_TRANSPORT, JSON_FACTORY, credential)
                .setApplicationName("Google Drive IAM Example")
                .build();
	
	
		//1.Create a folder for testing
		File folderMetadata=new File();
		folderMetadata.setName("IAM_TEST_FOLDER");
		folderMetadata.setMimeType("application/vnd.google-apps.folder");
		
		File folder=service.files().create(folderMetadata)
				.setFields("id,name").execute();
		String folderId=folder.getId();
		System.out.println("Created Folder:"+folder.getName()+"(ID: "+folderId+").");
		
		//2.Upload word document file under newly created folder
		String localFilePath="E:\\Sem_3\\DSCC\\Pract6_GDrive_IAM_Folder.docx" ;//Change this path according to you
		java.io.File localFile=new java.io.File(localFilePath);
		if(!localFile.exists()) {
			System.out.println("local Docx file not found at: "+localFilePath);
			return;
		}
		
		com.google.api.services.drive.model.File fileMetadata=new com.google.api.services.drive.model.File();
		fileMetadata.setName("GDRIVE_File_IAM.docx");
		fileMetadata.setParents(Collections.singletonList(folderId));//upload inside folder
		com.google.api.client.http.FileContent mediaContent =new com.google.api.client.http.FileContent(
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
				localFile
		);
		
		File uploadedFile=service.files().create(fileMetadata,mediaContent)
				.setFields("id,name,parents")
				.execute();
		System.out.println("Uploaded file: "+uploadedFile.getName()+"(ID: "+uploadedFile.getId()+") inside Folder: "+ folder.getName());
		
		// 3.share folder with user
		Permission userPermission = new Permission()
                .setType("user")
                .setRole("writer") //reader,writer,commenter,owner
                //.setEmailAddress("shariqsolkar555@gmail.com"); //target user email
                .setEmailAddress("mariyahodekar1@gmail.com"); 

		service.permissions().create(folderId, userPermission)
                    .setSendNotificationEmail(true)  //send email to user
                    .execute();
		
		System.out.println("Folder Shared to other user:" );
		//4. List Permission for the folder
        PermissionList permissions=service.permissions().list(folderId).execute();
        for(Permission perm:permissions.getPermissions()) {
       	 System.out.println("Permission ID: "+perm.getId()+
       			 ",Type: "+perm.getType()+
       			 ",Role: "+perm.getRole());
        }
       
        //5. Update Permission (eg change user from writer to reader)
        
        if(!permissions.getPermissions().isEmpty()) {
        	String permissionId="";
        	 for (Permission perm : permissions.getPermissions()) {//should not be owner so this loop
        		 if("owner".equalsIgnoreCase(perm.getRole())){
        			 continue;
        		 }
        		 permissionId=perm.getId();
        		 break;
        	 }
        	 //Above for loop or below line
	       	//String permissionId=permissions.getPermissions().get(1).getId();
	       	Permission newPermission=new Permission().setRole("reader");
	       	service.permissions().update(folderId, permissionId, newPermission).execute();
	       	System.out.println("Updated User Role to Reader.");
        }
        
		//6.Remove user permission
		if(!permissions.getPermissions().isEmpty()) {
			String permissionId="";
       	 	for (Permission perm : permissions.getPermissions()) {//should not be owner so this loop
       	 		if("owner".equalsIgnoreCase(perm.getRole())){
       	 			continue;
       	 		}
       	 		permissionId=perm.getId();
       	 		break;
       	 	}
       	 	//Above for loop or below line
			//String permissionId=permissions.getPermissions().get(1).getId();
			service.permissions().delete(folderId, permissionId).execute();
			System.out.println("Removed user access from folder.");
			
		}
		
			
	}
}
